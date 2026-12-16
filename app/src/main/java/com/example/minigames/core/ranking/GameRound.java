package com.example.minigames.core.ranking;

import com.example.minigames.core.player.Player;

import java.util.HashSet;
import java.util.Set;

/**
 * 게임 한 라운드. 게임 화면에 들어올 때 시작하고 나가면 끝난다.
 *
 * <p>한 사람이 끝낼 때마다 바로 저장하므로 앱이 갑자기 꺼져도 앞사람 기록이 사라지지 않는다.
 * 다시 하면 새 기록으로 덮어쓴다. 라운드를 취소하면 라운드를 시작하기 전의 기록으로 되돌린다.
 */
public final class GameRound {

    private final RankingStore store;
    private final String gameId;
    /** 라운드를 시작할 때의 기록. 취소하면 이 기록으로 되돌린다. */
    private final Ranking before;
    /** 이번 라운드에 기록을 남긴 사람의 번호. */
    private final Set<Integer> played = new HashSet<>();

    public GameRound(RankingStore store, String gameId) {
        this.store = store;
        this.gameId = gameId;
        this.before = store.load(gameId);
    }

    /** 이 사람의 기록을 저장한다. 이미 기록이 있으면 새 기록으로 바꾼다. */
    public void record(Player player, long value) {
        store.addRecord(gameId, player, value);
        played.add(player.getId());
    }

    /** 이번 라운드의 기록을 모두 취소하고 이전 기록으로 되돌린다. */
    public void cancel() {
        Ranking ranking = store.load(gameId);
        ranking.restorePlayers(played, before);
        store.save(gameId, ranking);
        played.clear();
    }
}
