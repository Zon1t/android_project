package com.example.minigames.game.curling;

/** 컬링 기준값 모음. 현장에서 던져 보고 조정한다. */
public final class CurlingConfig {

    /** 게임 목록과 랭킹 저장에 쓰는 이름. */
    public static final String GAME_ID = "curling";

    /** 과녁으로 쓰는 비콘의 MAC 주소. 비콘을 바꾸면 여기를 고친다. (대문자) */
    public static final String TARGET_ADDRESS = "AC:23:3F:5B:DE:32";

    /** 버튼을 누른 뒤 스톤을 던지고 완전히 멈출 때까지 기다리는 시간. */
    public static final long THROW_TIME_MS = 10_000;

    /** 멈춘 뒤 신호를 재는 기본 시간. 길수록 값이 안정된다. */
    public static final long MEASURE_TIME_MS = 5_000;

    /** 신호를 드물게 보내는 비콘을 위해, 신호가 모자라면 이 시간까지 더 기다린다. */
    public static final long MAX_MEASURE_TIME_MS = 20_000;

    /** 신호를 이보다 적게 받으면 기록으로 인정하지 않고 다시 던진다. */
    public static final int MIN_SAMPLES = 5;

    /** 평균에 쓰는 신호 개수. 측정 중에 이보다 많이 받으면 마지막 값들만 평균 낸다. */
    public static final int AVERAGE_SAMPLES = 16;

    /** 화면에 보여줄 점수의 기준. 이 신호 세기보다 세면 100점. 과녁에 휴대폰을 올려 둔 값에 맞춘다. */
    public static final int FULL_POINT_RSSI = -25;

    /** 이 신호 세기보다 약하면 0점. 던져 보니 멀리서도 점수가 높아 올렸다. 더 멀리까지 점수를 주려면 값을 낮춘다. */
    public static final int ZERO_POINT_RSSI = -61;

    /** 결과 화면에 보여줄 랭킹 인원. */
    public static final int LEADERBOARD_SIZE = 5;

    private CurlingConfig() {
    }
}
