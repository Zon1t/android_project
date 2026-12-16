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
    public void removeSince_removesOnlyNewerRecords() {
        Ranking ranking = new Ranking();
        ranking.add(rec(1, "종협", 11, 1_000));
        ranking.add(rec(2, "승현", 9, 2_000));
        ranking.add(rec(1, "종협", 7, 3_000));

        assertEquals(true, ranking.removeSince(2_000));
        assertEquals(1, ranking.size());
        assertEquals(1_000, ranking.getAll().get(0).getRecordedAt());
        assertEquals(false, ranking.removeSince(5_000));
    }
}
