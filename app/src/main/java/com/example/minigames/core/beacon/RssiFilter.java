package com.example.minigames.core.beacon;

import java.util.ArrayDeque;
import java.util.Deque;

/** 최근 RSSI 몇 개의 이동 평균을 구해 값이 튀는 것을 줄인다. */
final class RssiFilter {

    private final int windowSize;
    private final Deque<Integer> values = new ArrayDeque<>();
    private int sum;

    RssiFilter(int windowSize) {
        if (windowSize < 1) {
            throw new IllegalArgumentException("windowSize는 1 이상이어야 한다: " + windowSize);
        }
        this.windowSize = windowSize;
    }

    /** 새 값을 넣고 현재 평균을 돌려준다. */
    double add(int rssi) {
        values.addLast(rssi);
        sum += rssi;
        if (values.size() > windowSize) {
            sum -= values.removeFirst();
        }
        return (double) sum / values.size();
    }

    void clear() {
        values.clear();
        sum = 0;
    }
}
