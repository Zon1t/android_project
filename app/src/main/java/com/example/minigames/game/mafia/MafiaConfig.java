package com.example.minigames.game.mafia;

/** 마피아 기준값 모음. */
public final class MafiaConfig {

    /** 게임 목록에 쓰는 이름. */
    public static final String GAME_ID = "mafia";

    public static final int MIN_PLAYERS = 4;

    /** 이 인원부터 마피아가 2명이 된다. */
    public static final int TWO_MAFIA_PLAYERS = 6;

    /** "눈을 감아 주세요" 뒤에 다음 안내까지 쉬는 시간. */
    public static final long EYES_CLOSE_MS = 3_000;

    /**
     * 이미 죽은 의사나 경찰 차례에 기다리는 시간의 범위.
     * 바로 넘어가면 그 역할이 죽었다는 것을 모두가 알게 되므로, 고르는 척 기다린다.
     */
    public static final long DEAD_ROLE_WAIT_MIN_MS = 5_000;
    public static final long DEAD_ROLE_WAIT_MAX_MS = 10_000;

    private MafiaConfig() {
    }
}
