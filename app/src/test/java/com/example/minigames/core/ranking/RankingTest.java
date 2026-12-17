package com.example.minigames.core.ranking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.List;

public class RankingTest {

    private static ScoreRecord rec(int playerId, String name, long value, long at) {
        return new ScoreRecord(playerId, name, value, at);
    }

    @Test
    public void leaderboard_lowerIsBetter_keepsBestPerPlayerAndSorts() {
        Ranking ranking = new Ranking();
        ranking.add(rec(1, "예은", 12_000, 1));
        ranking.add(rec(2, "지훈", 10_500, 2));
        ranking.add(rec(1, "예은", 9_800, 3)); // 예은의 최고 기록
        ranking.add(rec(3, "민수", 11_000, 4));

        List<ScoreRecord> board = ranking.getLeaderboard(ScoreOrder.LOWER_IS_BETTER);

        assertEquals(3, board.size());
        assertEquals(9_800, board.get(0).getValue());
        assertEquals("지훈", board.get(1).getPlayerName());
        assertEquals("민수", board.get(2).getPlayerName());
    }

    @Test
    public void leaderboard_higherIsBetter_sortsDescending() {
        Ranking ranking = new Ranking();
        ranking.add(rec(1, "예은", 30, 1));
        ranking.add(rec(2, "지훈", 50, 2));
        ranking.add(rec(1, "예은", 40, 3));

        List<ScoreRecord> board = ranking.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER);

        assertEquals(2, board.size());
        assertEquals(50, board.get(0).getValue());
        assertEquals(40, board.get(1).getValue());
    }

    @Test
    public void leaderboard_tie_earlierRecordWins() {
        Ranking ranking = new Ranking();
        ranking.add(rec(2, "지훈", 10_000, 200));
        ranking.add(rec(1, "예은", 10_000, 100));

        List<ScoreRecord> board = ranking.getLeaderboard(ScoreOrder.LOWER_IS_BETTER);

        assertEquals("예은", board.get(0).getPlayerName());
    }

    @Test
    public void add_overLimit_dropsOldest() {
        Ranking ranking = new Ranking();
        for (int i = 0; i < RankingConfig.MAX_RECORDS_PER_GAME + 5; i++) {
            ranking.add(rec(1, "예은", i, i));
        }
        assertEquals(RankingConfig.MAX_RECORDS_PER_GAME, ranking.size());
        assertEquals(5, ranking.getAll().get(0).getValue());
    }

    @Test
    public void personalBest_returnsBestOrNull() {
        Ranking ranking = new Ranking();
        ranking.add(rec(1, "예은", 12_000, 1));
        ranking.add(rec(1, "예은", 9_800, 2));
        ranking.add(rec(2, "지훈", 5_000, 3));

        assertEquals(9_800, ranking.getPersonalBest(1, ScoreOrder.LOWER_IS_BETTER).getValue());
        assertEquals(12_000, ranking.getPersonalBest(1, ScoreOrder.HIGHER_IS_BETTER).getValue());
        assertNull(ranking.getPersonalBest(99, ScoreOrder.LOWER_IS_BETTER));
    }

    @Test
    public void leaderboard_empty_returnsEmptyList() {
        assertEquals(0, new Ranking().getLeaderboard(ScoreOrder.LOWER_IS_BETTER).size());
    }

    @Test
    public void removePlayer_removesOnlyThatPlayersRecords() {
        Ranking ranking = new Ranking();
        ranking.add(rec(1, "종협", 11, 1));
        ranking.add(rec(2, "예은", 9, 2));
        ranking.add(rec(1, "종협", 7, 3));

        assertEquals(true, ranking.removePlayer(1));
        assertEquals(1, ranking.size());
        assertEquals("예은", ranking.getAll().get(0).getPlayerName());
        assertEquals(false, ranking.removePlayer(1));
    }

    @Test
    public void 다시_하면_더_나쁜_기록이어도_새_기록으로_바뀐다() {
        Ranking ranking = new Ranking();
        ranking.add(rec(1, "종협", 50, 1));
        ranking.add(rec(2, "예은", 40, 2));
        ranking.replace(rec(1, "종협", 30, 3));

        List<ScoreRecord> board = ranking.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER);
        assertEquals(2, board.size());
        assertEquals("예은", board.get(0).getPlayerName());
        assertEquals(30, board.get(1).getValue());
    }

    private static ScoreRecord inRound(int playerId, String name, long value, long at, long round) {
        return new ScoreRecord(playerId, name, value, at, round);
    }

    @Test
    public void 같은_라운드에서만_덮어쓰고_이전_라운드는_남는다() {
        Ranking ranking = new Ranking();
        ranking.replace(inRound(1, "종협", 50, 1, 100));
        ranking.replace(inRound(1, "종협", 30, 2, 200)); // 새 라운드
        ranking.replace(inRound(1, "종협", 40, 3, 200)); // 같은 라운드에서 다시

        assertEquals(2, ranking.size());
        assertEquals(50, ranking.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER, 100).get(0).getValue());
        assertEquals(40, ranking.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER, 200).get(0).getValue());
    }

    @Test
    public void 기본_순위표는_가장_최근_라운드() {
        Ranking ranking = new Ranking();
        ranking.add(inRound(1, "종협", 50, 1, 100));
        ranking.add(inRound(2, "예은", 40, 2, 200));
        List<ScoreRecord> board = ranking.getLeaderboard(ScoreOrder.HIGHER_IS_BETTER);
        assertEquals(1, board.size());
        assertEquals("예은", board.get(0).getPlayerName());
    }

    @Test
    public void 라운드_목록은_기록이_있는_라운드만_오래된_순서() {
        Ranking ranking = new Ranking();
        ranking.add(inRound(1, "종협", 50, 1, 300));
        ranking.add(inRound(2, "예은", 40, 2, 100));
        ranking.add(inRound(1, "종협", 45, 3, 100));
        assertEquals(java.util.Arrays.asList(100L, 300L), ranking.getRoundIds());
    }

    @Test
    public void 라운드를_취소하면_그_라운드_기록만_사라진다() {
        Ranking ranking = new Ranking();
        ranking.add(inRound(1, "종협", 50, 1, 100));
        ranking.add(inRound(1, "종협", 30, 2, 200));
        ranking.add(inRound(2, "예은", 40, 3, 200));

        assertEquals(true, ranking.removeRound(200));
        assertEquals(1, ranking.size());
        assertEquals(java.util.Collections.singletonList(100L), ranking.getRoundIds());
        assertEquals(false, ranking.removeRound(200));
    }

    @Test
    public void 이번_라운드에_기록이_있는지() {
        Ranking ranking = new Ranking();
        ranking.add(inRound(1, "종협", 50, 1, 100));
        assertEquals(true, ranking.hasRecord(1, 100));
        assertEquals(false, ranking.hasRecord(1, 200));
        assertEquals(true, ranking.hasRecord(1));
    }
}
