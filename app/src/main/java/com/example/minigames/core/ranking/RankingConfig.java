package com.example.minigames.core.ranking;

/** 랭킹 저장 기준값. */
public final class RankingConfig {

    /** 게임 하나에 남겨 두는 최대 기록 수 (모든 라운드 합). 넘으면 가장 오래된 기록부터 지운다. */
    public static final int MAX_RECORDS_PER_GAME = 500;

    private RankingConfig() {
    }
}
