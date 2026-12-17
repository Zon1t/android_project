package com.example.minigames.core.ranking;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.minigames.core.player.Player;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class OverallScoreTest {

    private static final Player A = new Player(1, "예은");
    private static final Player B = new Player(2, "지훈");
    private static final Player C = new Player(3, "민수");
    private static final Player D = new Player(4, "수아");
    private static final List<Player> FOUR = Arrays.asList(A, B, C, D);

    private static ScoreRecord rec(Player p, long value) {
        return new ScoreRecord(p.getId(), p.getName(), value, 0);
    }

    @Test
    public void fourPlayers_getFourThreeTwoOne() {
        List<ScoreRecord> board = Arrays.asList(rec(B, 10), rec(A, 8), rec(D, 5), rec(C, 3));
        Map<Integer, Integer> points = OverallScore.gamePoints(FOUR, board);
        assertEquals(4, (int) points.get(B.getId()));
        assertEquals(3, (int) points.get(A.getId()));
        assertEquals(2, (int) points.get(D.getId()));
        assertEquals(1, (int) points.get(C.getId()));
    }

    @Test
    public void tieForFirst_getsFourFourTwoOne() {
        // A의 예시: 4명 중 2명이 공동 1등이면 4, 4, 2, 1점
        List<ScoreRecord> board = Arrays.asList(rec(A, 12), rec(B, 12), rec(C, 9), rec(D, 7));
        Map<Integer, Integer> points = OverallScore.gamePoints(FOUR, board);
        assertEquals(4, (int) points.get(A.getId()));
        assertEquals(4, (int) points.get(B.getId()));
        assertEquals(2, (int) points.get(C.getId()));
        assertEquals(1, (int) points.get(D.getId()));
    }

    @Test
    public void tieInMiddle_sameScore() {
        List<ScoreRecord> board = Arrays.asList(rec(A, 12), rec(B, 9), rec(C, 9), rec(D, 7));
        Map<Integer, Integer> points = OverallScore.gamePoints(FOUR, board);
        assertEquals(4, (int) points.get(A.getId()));
        assertEquals(3, (int) points.get(B.getId()));
        assertEquals(3, (int) points.get(C.getId()));
        assertEquals(1, (int) points.get(D.getId()));
    }

    @Test
    public void scaleIsParticipantCount_notRosterSize() {
        // 4명 등록, 2명만 했으면 1등 2점, 2등 1점. 안 한 사람은 0점.
        List<ScoreRecord> board = Arrays.asList(rec(C, 5), rec(A, 3));
        List<OverallScore.Row> rows = OverallScore.calculate(FOUR, Collections.singletonList(Collections.singletonList(board)));
        assertEquals(2, rowOf(rows, C).getGamePoints(0));
        assertEquals(1, rowOf(rows, A).getGamePoints(0));
        assertEquals(0, rowOf(rows, B).getGamePoints(0));
        assertEquals(0, rowOf(rows, D).getGamePoints(0));
    }

    @Test
    public void deletedPlayer_isSkipped() {
        // 명단에 없는 플레이어(번호 99)는 순위에서 빠지고, 다음 사람이 1등이 된다.
        ScoreRecord ghost = new ScoreRecord(99, "예은", 100, 0);
        List<ScoreRecord> board = Arrays.asList(ghost, rec(A, 50), rec(B, 40));
        Map<Integer, Integer> points = OverallScore.gamePoints(FOUR, board);
        assertEquals(2, (int) points.get(A.getId()));
        assertEquals(1, (int) points.get(B.getId()));
        assertNull(points.get(99));
    }

    @Test
    public void totals_sumAcrossGames_andRankWithTies() {
        List<ScoreRecord> game1 = Arrays.asList(rec(A, 10), rec(B, 9), rec(C, 8), rec(D, 7)); // A4 B3 C2 D1
        List<ScoreRecord> game2 = Arrays.asList(rec(B, 10), rec(A, 9), rec(D, 8), rec(C, 7)); // B4 A3 D2 C1
        List<OverallScore.Row> rows = OverallScore.calculate(FOUR, Arrays.asList(Collections.singletonList(game1), Collections.singletonList(game2)));

        // A 7, B 7, C 3, D 3 → 공동 1등 둘, 공동 3등 둘
        assertEquals(7, rows.get(0).getTotal());
        assertEquals(1, rows.get(0).getRank());
        assertEquals(1, rows.get(1).getRank());
        assertEquals(3, rows.get(2).getRank());
        assertEquals(3, rows.get(3).getRank());
        // 같은 합계면 등록 순서
        assertEquals(A, rows.get(0).getPlayer());
        assertEquals(B, rows.get(1).getPlayer());
        assertEquals(C, rows.get(2).getPlayer());
    }

    @Test
    public void noPlayers_emptyResult() {
        assertEquals(0, OverallScore.calculate(Collections.emptyList(),
                Collections.singletonList(Collections.emptyList())).size());
    }

    private static OverallScore.Row rowOf(List<OverallScore.Row> rows, Player p) {
        for (OverallScore.Row r : rows) {
            if (r.getPlayer().equals(p)) {
                return r;
            }
        }
        throw new AssertionError("no row for " + p);
    }

    @Test
    public void addingPlayerWhoHasNotPlayed_doesNotChangePoints() {
        List<ScoreRecord> board = Arrays.asList(rec(A, 10), rec(B, 8));
        Map<Integer, Integer> before = OverallScore.gamePoints(Arrays.asList(A, B), board);
        Map<Integer, Integer> after = OverallScore.gamePoints(Arrays.asList(A, B, C), board);
        assertEquals(before, after);
    }

    @Test
    public void roundsAreSummedPerGame() {
        // A의 예: 컬링 1라운드 4점, 2라운드 2점이면 컬링은 6점
        List<ScoreRecord> round1 = Arrays.asList(rec(A, 10), rec(B, 9), rec(C, 8), rec(D, 7)); // A 4점
        List<ScoreRecord> round2 = Arrays.asList(rec(B, 10), rec(C, 9), rec(A, 8), rec(D, 7)); // A 2점
        List<OverallScore.Row> rows = OverallScore.calculate(FOUR,
                Collections.singletonList(Arrays.asList(round1, round2)));
        assertEquals(6, rowOf(rows, A).getGamePoints(0));
        assertEquals(7, rowOf(rows, B).getGamePoints(0)); // 3 + 4
        assertEquals(5, rowOf(rows, C).getGamePoints(0)); // 2 + 3
        assertEquals(2, rowOf(rows, D).getGamePoints(0)); // 1 + 1
    }

    @Test
    public void roundWithFewerPlayers_usesThatRoundsParticipantCount() {
        List<ScoreRecord> round1 = Arrays.asList(rec(A, 10), rec(B, 9), rec(C, 8)); // A 3점
        List<ScoreRecord> round2 = Arrays.asList(rec(B, 10), rec(A, 9));            // A 1점, C 0점
        List<OverallScore.Row> rows = OverallScore.calculate(FOUR,
                Collections.singletonList(Arrays.asList(round1, round2)));
        assertEquals(4, rowOf(rows, A).getGamePoints(0));
        assertEquals(1, rowOf(rows, C).getGamePoints(0));
        assertEquals(0, rowOf(rows, D).getGamePoints(0));
    }
}
