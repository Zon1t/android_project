package com.example.minigames.core.beacon;

/**
 * 비콘 기준값 모음. 실제 비콘과 폰으로 신호를 잰 뒤 조정한다.
 * RSSI는 음수이며 0에 가까울수록 신호가 세다.
 */
public final class BeaconConfig {

    /** 이동 평균에 쓰는 최근 RSSI 개수. */
    public static final int RSSI_WINDOW_SIZE = 8;

    /** 평균이 이 값 이상이면 "매우 가까움"으로 들어간다. */
    public static final int VERY_NEAR_ENTER_RSSI = -60;
    /** "매우 가까움"에서 평균이 이 값보다 작아지면 벗어난다. */
    public static final int VERY_NEAR_EXIT_RSSI = -65;

    /** 평균이 이 값 이상이면 "가까움"으로 들어간다. */
    public static final int NEAR_ENTER_RSSI = -75;
    /** "가까움"에서 평균이 이 값보다 작아지면 벗어난다. */
    public static final int NEAR_EXIT_RSSI = -80;

    /** 이 시간 동안 신호가 없으면 "신호 없음"으로 본다. */
    public static final long SIGNAL_TIMEOUT_MS = 3_000;

    private BeaconConfig() {
    }
}
