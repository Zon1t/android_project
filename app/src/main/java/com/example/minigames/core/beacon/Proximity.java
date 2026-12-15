package com.example.minigames.core.beacon;

/** 비콘과의 근접 단계. 화면 문자열은 각 화면에서 정한다. */
public enum Proximity {
    VERY_NEAR,
    NEAR,
    FAR,
    /** 일정 시간 신호를 받지 못한 상태. FAR와 다르게 다룬다. */
    NO_SIGNAL
}
