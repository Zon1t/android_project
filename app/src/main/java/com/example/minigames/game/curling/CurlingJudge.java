package com.example.minigames.game.curling;

import java.util.ArrayList;
import java.util.List;

/** 기록을 서로 비교해 순위를 매긴다. */
final class CurlingJudge {

    private CurlingJudge() {
    }

    /** 신호가 센 순서로 정렬한다. 첫 번째가 1위다. */
    static List<CurlingRecord> rank(List<CurlingRecord> records) {
        List<CurlingRecord> sorted = new ArrayList<>(records);
        sorted.sort((a, b) -> Double.compare(b.getAverageRssi(), a.getAverageRssi()));
        return sorted;
    }
}
