package com.example.minigames.game.shuttlerun;

/** 기록(ms)을 "12.34" 같은 초 단위 문자열로 바꾼다. 안드로이드에 의존하지 않는다. */
final class TimeFormat {

    private TimeFormat() {
    }

    /** 소수점 둘째 자리까지 버림. 예: 12345ms → "12.34" */
    static String seconds(long ms) {
        long safe = Math.max(0, ms);
        long centis = safe / 10;
        long whole = centis / 100;
        long fraction = centis % 100;
        return whole + "." + (fraction < 10 ? "0" : "") + fraction;
    }
}
