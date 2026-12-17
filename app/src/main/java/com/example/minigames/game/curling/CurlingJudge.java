package com.example.minigames.game.curling;

/** 신호 세기를 랭킹에 저장할 값과 화면에 보여줄 점수로 바꾼다. 신호가 셀수록 과녁에 가깝다. */
final class CurlingJudge {

    /** 랭킹은 정수만 저장하므로 0.1dBm 단위로 바꾼다. */
    private static final int SCORE_PER_DBM = 10;

    private CurlingJudge() {
    }

    /**
     * 랭킹에 저장할 값. 클수록 좋은 기록이다. 예: -52.3 → -523
     * 0점보다 약한 신호는 0점 기준값으로, 100점보다 센 신호는 100점 기준값으로 저장해
     * 화면에 같은 점수로 보이는 사람은 같은 등수가 되게 한다.
     */
    static long toScore(double averageRssi) {
        double rssi = Math.max(CurlingConfig.ZERO_POINT_RSSI,
                Math.min(CurlingConfig.FULL_POINT_RSSI, averageRssi));
        return Math.round(rssi * SCORE_PER_DBM);
    }

    /**
     * 저장한 값을 알아보기 쉬운 0~100점으로 바꾼다. 화면 표시에만 쓰고, 순위는 저장한 값으로 정한다.
     * 신호 세기를 비교하기 쉽게 바꾼 값일 뿐 실제 거리(m)는 아니다.
     */
    static double toPoints(long score) {
        double rssi = (double) score / SCORE_PER_DBM;
        double points = (rssi - CurlingConfig.ZERO_POINT_RSSI) * 100
                / (CurlingConfig.FULL_POINT_RSSI - CurlingConfig.ZERO_POINT_RSSI);
        return Math.max(0, Math.min(100, points));
    }
}
