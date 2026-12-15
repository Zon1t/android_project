package com.example.minigames.core.ranking;

/** 기록의 좋고 나쁨을 정하는 방향. 게임마다 하나를 고른다. */
public enum ScoreOrder {
    /** 값이 작을수록 좋다. 왕복 달리기 시간(ms)처럼. */
    LOWER_IS_BETTER,
    /** 값이 클수록 좋다. 점수나 높이처럼. */
    HIGHER_IS_BETTER
}
