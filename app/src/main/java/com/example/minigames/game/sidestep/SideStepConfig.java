package com.example.minigames.game.sidestep;

/** 카드 사이드 스텝 기준값 모음. 현장에서 자주 조정한다. */
public final class SideStepConfig {

    /** 게임 목록과 랭킹 저장에 쓰는 이름. */
    public static final String GAME_ID = "sidestep";

    /** 한 판에 찍는 색의 개수. 바꾸면 TOTAL_DISTANCE도 그 개수로 만들 수 있는 값인지 테스트로 확인한다. */
    public static final int COURSE_SIZE = 6;

    /**
     * 한 판에 옆으로 움직이는 총 거리. 블록 한 칸이 1이고 가운데(4번째와 5번째 블록 사이)에서 출발한다.
     * 사람마다 경로는 달라도 이 거리는 같아서 공정하다. 가운데에서 첫 블록까지가 항상 반 칸으로 끝나므로
     * 이 값도 .5로 끝나야 한다. 클수록 많이 움직인다 (6개를 찍을 때 6.5 ~ 28.5).
     */
    public static final double TOTAL_DISTANCE = 20.5;

    /** 시작을 누른 뒤 출발 자리에 설 때까지 세는 시간(초). */
    public static final int COUNTDOWN_SECONDS = 3;

    /** 시간 표시를 고치는 간격(ms). */
    public static final long TIMER_TICK_MS = 50;

    /** 결과 화면에 보여줄 랭킹 인원. */
    public static final int LEADERBOARD_SIZE = 5;

    private SideStepConfig() {
    }
}
