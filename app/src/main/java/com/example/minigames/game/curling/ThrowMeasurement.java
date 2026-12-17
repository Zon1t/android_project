package com.example.minigames.game.curling;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 스톤이 멈춘 뒤 측정 시간 동안 받은 신호를 모아 평균을 낸다.
 * 신호를 많이 받으면 마지막 {@link CurlingConfig#AVERAGE_SAMPLES}개만 평균 낸다.
 * 측정을 시작한 직후에는 스톤이 아직 덜 멈췄을 수 있어서다.
 */
final class ThrowMeasurement {

    /** 이번 측정에서 받은 신호 전체 개수. 화면 표시와 기록 인정에 쓴다. */
    private int count;
    /** 평균에 쓸 최근 값들. 가장 오래된 값이 맨 앞이다. */
    private final Deque<Integer> recent = new ArrayDeque<>();
    private long sum;

    void add(int rssi) {
        count++;
        recent.addLast(rssi);
        sum += rssi;
        if (recent.size() > CurlingConfig.AVERAGE_SAMPLES) {
            sum -= recent.removeFirst(); // 가장 오래된 값을 뺀다.
        }
    }

    int getCount() {
        return count;
    }

    /** 기록으로 쓸 만큼 신호를 받았으면 true. */
    boolean isValid() {
        return count >= CurlingConfig.MIN_SAMPLES;
    }

    /** 최근 값들의 평균. 받은 값이 기준 개수보다 적으면 받은 값 전체의 평균이다. */
    double getAverage() {
        if (count == 0) {
            throw new IllegalStateException("받은 신호가 없다");
        }
        return (double) sum / recent.size();
    }
}
