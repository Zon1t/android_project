package com.example.minigames.core.ranking;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class RoundRankTest {

    @Test
    public void 기록이_모두_다르면_순서대로_1등부터다() {
        assertArrayEquals(new int[]{1, 2, 3}, ranksOf(30, 20, 10));
    }

    @Test
    public void 기록이_같으면_같은_등수이고_다음_등수는_건너뛴다() {
        assertArrayEquals(new int[]{1, 1, 3, 4}, ranksOf(9, 9, 7, 5));
        assertArrayEquals(new int[]{1, 2, 2, 2}, ranksOf(9, 7, 7, 7));
    }

    private static int[] ranksOf(long... values) {
        List<ScoreRecord> board = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            board.add(new ScoreRecord(i + 1, "사람" + i, values[i], 0));
        }
        int[] ranks = new int[values.length];
        for (int i = 0; i < ranks.length; i++) {
            ranks[i] = RoundRank.of(board, i);
        }
        return ranks;
    }
}
