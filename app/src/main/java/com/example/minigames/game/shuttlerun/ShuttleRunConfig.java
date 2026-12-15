package com.example.minigames.game.shuttlerun;

/** 왕복 달리기 기준값. 현장에서 자주 조정한다. */
final class ShuttleRunConfig {

    /** 게임 id. 랭킹 저장 키로도 쓴다. */
    static final String GAME_ID = "shuttlerun";

    /** 찍는 총 횟수. 출발(1) → 반대(2) → 출발(3) → 반대(4) → 출발(5). 홀수여야 출발 기둥에서 끝난다. */
    static final int TOTAL_TAPS = 5;

    /** 결과 화면에 보여줄 랭킹 인원. */
    static final int LEADERBOARD_SIZE = 5;

    /** 달리는 동안 시간 표시를 고치는 간격(ms). */
    static final long TIMER_TICK_MS = 50;

    private ShuttleRunConfig() {
    }
}
