package com.example.minigames.game.curling;

import java.util.ArrayList;
import java.util.List;

/** 기록을 서로 비교해 순위를 매긴다. */
final class CurlingJudge {

    private CurlingJudge() {
    }

    /**
     * 신호 세기를 알아보기 쉬운 0~100점으로 바꾼다. 화면 표시에만 쓰고, 순위는 신호 세기로 정한다.
     * 신호 세기를 비교하기 쉽게 바꾼 값일 뿐 실제 거리(m)는 아니다.
     */
    static double toPoints(double averageRssi) {
        double points = (averageRssi - CurlingConfig.ZERO_POINT_RSSI) * 100
                / (CurlingConfig.FULL_POINT_RSSI - CurlingConfig.ZERO_POINT_RSSI);
        return Math.max(0, Math.min(100, points));
    }

    /** 신호가 센 순서로 정렬한다. 첫 번째가 1위다. */
    static List<CurlingRecord> rank(List<CurlingRecord> records) {
        List<CurlingRecord> sorted = new ArrayList<>(records);
        sorted.sort((a, b) -> Double.compare(b.getAverageRssi(), a.getAverageRssi()));
        return sorted;
    }
}
