package com.example.minigames.game.colorsequence;

/** 색깔 순서 기억하기 기준값 모음. 현장에서 자주 조정한다. */
public final class ColorSequenceConfig {

    /** 게임 목록과 랭킹 저장에 쓰는 이름. */
    public static final String GAME_ID = "colorsequence";

    /** 순서를 보여줄 때 색 하나를 켜 두는 시간. */
    public static final long SHOW_COLOR_MS = 700;

    /** 색과 색 사이에 꺼 두는 시간. */
    public static final long SHOW_GAP_MS = 250;

    /** 순서를 보여주기 전에 쉬는 시간. */
    public static final long BEFORE_SHOW_MS = 1_000;

    /** 결과 화면에 보여줄 랭킹 인원. */
    public static final int LEADERBOARD_SIZE = 5;

    private ColorSequenceConfig() {
    }
}
