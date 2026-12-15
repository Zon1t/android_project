package com.example.minigames.game.curling;

import com.example.minigames.core.player.Player;

/** 한 사람의 기록. 평균 신호가 클수록(0에 가까울수록) 과녁에 가깝다. */
final class CurlingRecord {

    private final Player player;
    private final double averageRssi;

    CurlingRecord(Player player, double averageRssi) {
        this.player = player;
        this.averageRssi = averageRssi;
    }

    Player getPlayer() {
        return player;
    }

    double getAverageRssi() {
        return averageRssi;
    }

    /**
     * 랭킹에 저장할 값. 랭킹은 정수만 받으므로 0.1dBm 단위로 바꾼다. 예: -62.3 → -623
     * 클수록 좋은 기록이다.
     */
    long toScore() {
        return Math.round(averageRssi * 10);
    }
}
