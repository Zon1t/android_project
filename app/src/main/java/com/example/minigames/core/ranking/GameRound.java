package com.example.minigames.core.ranking;

import com.example.minigames.core.player.Player;

import java.util.List;

/**
 * 게임 한 라운드. 게임 화면에 들어올 때마다 새 라운드가 시작되고, 메인으로 나가면 끝난다.
 *
 * <p>규칙 (docs/roles.md "바뀌는 규칙"):
 * <ul>
 *   <li>한 사람이 끝낼 때마다 바로 저장하므로 앱이 갑자기 꺼져도 앞사람 기록이 사라지지 않는다</li>
 *   <li>같은 라운드에서 다시 하면 새 기록으로 덮어쓴다. 이전 라운드의 기록은 건드리지 않는다</li>
 *   <li>라운드를 취소하면 이번 라운드의 기록이 모두 사라진다. 끝낸 사람이 없는 라운드는 없는 것으로 친다</li>
 *   <li>종합 점수는 라운드마다 순위 점수를 매겨 모두 더한다 ({@link OverallScore})</li>
 * </ul>
 *
 * <p>사용법:
 * <pre>
 * round = new GameRound(rankingStore, GAME_ID);          // onCreate에서 한 번
 * if (round.hasRecord(player.getId())) { ... }           // 이번 라운드에 이미 했으면 다시 할지 묻기
 * round.record(player, value);                           // 한 사람이 끝났을 때
 * List&lt;ScoreRecord&gt; board = round.getLeaderboard(ORDER); // 결과 화면의 이번 라운드 순위
 * round.cancel();                                        // 라운드 전체 취소
 * </pre>
 */
public final class GameRound {

    private final RankingStore store;
    private final String gameId;
    private final long roundId;

    public GameRound(RankingStore store, String gameId) {
        this.store = store;
        this.gameId = gameId;
        this.roundId = store.newRoundId(gameId);
    }

    /** 이 사람의 기록을 이번 라운드에 저장한다. 이번 라운드에 이미 기록이 있으면 새 기록으로 바꾼다. */
    public void record(Player player, long value) {
        store.addRecord(gameId, roundId, player, value);
    }

    /** 이번 라운드의 기록을 모두 취소한다. 이전 라운드의 기록은 그대로 남는다. */
    public void cancel() {
        store.removeRound(gameId, roundId);
    }

    /** 이번 라운드에 이 사람의 기록이 있는지. 있으면 "다시 할까요?"를 묻는다. */
    public boolean hasRecord(int playerId) {
        return store.load(gameId).hasRecord(playerId, roundId);
    }

    /** 이번 라운드의 순위표. 게임 결과 화면에 쓴다. */
    public List<ScoreRecord> getLeaderboard(ScoreOrder order) {
        return store.getLeaderboard(gameId, roundId, order);
    }

    public long getRoundId() {
        return roundId;
    }
}
