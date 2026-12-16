package com.example.minigames.game.curling;

import com.example.minigames.core.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * 컬링 한 판의 진행. 고른 순서대로 한 번씩 던지고 한 바퀴가 끝나면 게임이 끝난다.
 * 차례인 사람을 건너뛸 수 있다. 건너뛴 사람은 기록이 없다(종합 점수 0점).
 */
final class CurlingGame {

    private final List<Player> players;
    private final List<CurlingRecord> records = new ArrayList<>();
    /** 지금까지 지나간 차례 수 (던진 사람 + 건너뛴 사람). */
    private int turnsDone;

    CurlingGame(List<Player> players) {
        if (players.size() < CurlingConfig.MIN_PLAYERS) {
            throw new IllegalArgumentException("참가자가 부족하다: " + players.size());
        }
        this.players = new ArrayList<>(players);
    }

    boolean isFinished() {
        return turnsDone == players.size();
    }

    /** 지금 던질 사람. */
    Player getCurrentPlayer() {
        if (isFinished()) {
            throw new IllegalStateException("이미 끝난 게임이다");
        }
        return players.get(turnsDone);
    }

    /** 지금 몇 번째 차례인지. 1부터 시작한다. */
    int getTurnNumber() {
        return turnsDone + 1;
    }

    int getPlayerCount() {
        return players.size();
    }

    /** 지금 던진 사람의 기록을 등록하고 다음 차례로 넘긴다. */
    void register(double averageRssi) {
        records.add(new CurlingRecord(getCurrentPlayer(), averageRssi));
        turnsDone++;
    }

    /** 지금 차례인 사람을 기록 없이 건너뛰고 다음 차례로 넘긴다. "이번 사람 제외하기"에 쓴다. */
    void skip() {
        getCurrentPlayer(); // 이미 끝났으면 예외
        turnsDone++;
    }

    /** 지금까지 등록된 기록을 1위부터 돌려준다. 건너뛴 사람은 없다. */
    List<CurlingRecord> getRanking() {
        return CurlingJudge.rank(records);
    }
}
