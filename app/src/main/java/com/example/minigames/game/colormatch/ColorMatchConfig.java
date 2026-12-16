package com.example.minigames.game.colormatch;

/** 색깔 맞추기 기준값. 현장에서 자주 조정한다. */
public final class ColorMatchConfig {

    /** 게임 id. 랭킹 저장 키로도 쓴다. */
    public static final String GAME_ID = "colormatch";

    /** 한 판의 길이(ms). */
    static final long DURATION_MS = 30_000;

    /** 시작 버튼을 누른 뒤 세는 초. */
    static final int COUNTDOWN_SECONDS = 3;

    /** 결과 화면에 보여줄 랭킹 인원. */
    static final int LEADERBOARD_SIZE = 5;

    /** 남은 시간 표시를 고치는 간격(ms). */
    static final long TIMER_TICK_MS = 50;

    /** 정답/오답 표시를 지우기까지의 시간(ms). */
    static final long FEEDBACK_MS = 400;

    private ColorMatchConfig() {
    }
}
