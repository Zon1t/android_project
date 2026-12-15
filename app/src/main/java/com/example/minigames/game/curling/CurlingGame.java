package com.example.minigames.game.curling;

import com.example.minigames.core.player.Player;

import java.util.ArrayList;
import java.util.List;

/** 컬링 한 판의 진행. 등록한 순서대로 한 번씩 던지고 한 바퀴가 끝나면 게임이 끝난다. */
final class CurlingGame {

    private final List<Player> players;
    private final List<CurlingRecord> records = new ArrayList<>();

    CurlingGame(List<Player> players) {
        if (players.size() < CurlingConfig.MIN_PLAYERS) {
            throw new IllegalArgumentException("참가자가 부족하다: " + players.size());
        }
        this.players = new ArrayList<>(players);
    }

    boolean isFinished() {
        return records.size() == players.size();
    }

    /** 지금 던질 사람. */
    Player getCurrentPlayer() {
        if (isFinished()) {
            throw new IllegalStateException("이미 끝난 게임이다");
        }
        return players.get(records.size());
    }

    /** 지금 몇 번째 차례인지. 1부터 시작한다. */
    int getTurnNumber() {
        return records.size() + 1;
    }

    int getPlayerCount() {
        return players.size();
    }

    /** 지금 던진 사람의 기록을 등록하고 다음 차례로 넘긴다. */
    void register(double averageRssi) {
        records.add(new CurlingRecord(getCurrentPlayer(), averageRssi));
    }

    /** 지금까지 등록된 기록을 1위부터 돌려준다. */
    List<CurlingRecord> getRanking() {
        return CurlingJudge.rank(records);
    }
}
