package com.example.minigames.game.curling;

/** 한 사람의 기록. 평균 신호가 클수록(0에 가까울수록) 과녁에 가깝다. */
final class CurlingRecord {

    private final String playerName;
    private final double averageRssi;

    CurlingRecord(String playerName, double averageRssi) {
        this.playerName = playerName;
        this.averageRssi = averageRssi;
    }

    String getPlayerName() {
        return playerName;
    }

    double getAverageRssi() {
        return averageRssi;
    }
}
