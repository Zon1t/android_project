package com.example.minigames.core.beacon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 비콘(MAC 주소)별로 평균, 근접 단계, 마지막 수신 시각을 관리한다.
 * 안드로이드에 의존하지 않도록 현재 시각을 밖에서 받는다.
 */
final class BeaconTracker {

    /** 안드로이드가 RSSI를 알 수 없을 때 주는 값. */
    private static final int RSSI_UNAVAILABLE = 127;

    private static final class State {
        final RssiFilter filter = new RssiFilter(BeaconConfig.RSSI_WINDOW_SIZE);
        final ProximityClassifier classifier = new ProximityClassifier();
        BeaconSignal signal;
        long lastSeenMs;
    }

    private final Map<String, State> states = new HashMap<>();

    /** 받은 신호를 반영한다. 쓸 수 없는 값이면 null을 돌려준다. */
    BeaconSignal onReceived(String address, BeaconId id, int rssi, long nowMs) {
        if (rssi == RSSI_UNAVAILABLE) {
            return null;
        }
        State state = states.get(address);
        if (state == null) {
            state = new State();
            states.put(address, state);
        }
        double average = state.filter.add(rssi);
        state.lastSeenMs = nowMs;
        state.signal = new BeaconSignal(
                address, id, rssi, average, state.classifier.update(average));
        return state.signal;
    }

    /** 새로 신호가 끊긴 비콘을 돌려준다. 끊긴 비콘마다 한 번만 나온다. */
    List<BeaconSignal> collectLost(long nowMs) {
        List<BeaconSignal> lost = new ArrayList<>();
        for (State state : states.values()) {
            if (!state.signal.hasSignal()
                    || nowMs - state.lastSeenMs < BeaconConfig.SIGNAL_TIMEOUT_MS) {
                continue;
            }
            BeaconSignal last = state.signal;
            state.signal = new BeaconSignal(last.getAddress(), last.getId(),
                    last.getLastRssi(), last.getAverageRssi(), Proximity.NO_SIGNAL);
            // 다시 잡혔을 때 예전 값이 평균에 섞이지 않게 한다.
            state.filter.clear();
            state.classifier.reset();
            lost.add(state.signal);
        }
        return lost;
    }

    void clear() {
        states.clear();
    }
}
