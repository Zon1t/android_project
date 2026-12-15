package com.example.minigames.game.curling;

/** 스톤이 멈춘 뒤 측정 시간 동안 받은 신호를 모아 평균을 낸다. */
final class ThrowMeasurement {

    private int count;
    private long sum;

    void add(int rssi) {
        count++;
        sum += rssi;
    }

    int getCount() {
        return count;
    }

    /** 기록으로 쓸 만큼 신호를 받았으면 true. */
    boolean isValid() {
        return count >= CurlingConfig.MIN_SAMPLES;
    }

    double getAverage() {
        if (count == 0) {
            throw new IllegalStateException("받은 신호가 없다");
        }
        return (double) sum / count;
    }
}
