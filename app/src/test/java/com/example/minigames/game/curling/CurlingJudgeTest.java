package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class CurlingJudgeTest {

    @Test
    public void 신호가_센_순서로_순위를_매긴다() {
        List<CurlingRecord> ranking = CurlingJudge.rank(Arrays.asList(
                new CurlingRecord("멀리", -90),
                new CurlingRecord("가까이", -50),
                new CurlingRecord("조금 멀리", -50.1)));
        assertEquals("가까이", ranking.get(0).getPlayerName());
        assertEquals("조금 멀리", ranking.get(1).getPlayerName());
        assertEquals("멀리", ranking.get(2).getPlayerName());
    }
}
