package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;

import com.example.minigames.core.player.Player;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class CurlingJudgeTest {

    private static CurlingRecord record(int id, String name, double rssi) {
        return new CurlingRecord(new Player(id, name), rssi);
    }

    @Test
    public void 신호가_센_순서로_순위를_매긴다() {
        List<CurlingRecord> ranking = CurlingJudge.rank(Arrays.asList(
                record(1, "멀리", -90), record(2, "가까이", -50), record(3, "조금 멀리", -50.1)));
        assertEquals("가까이", ranking.get(0).getPlayer().getName());
        assertEquals("조금 멀리", ranking.get(1).getPlayer().getName());
        assertEquals("멀리", ranking.get(2).getPlayer().getName());
    }

    @Test
    public void 신호가_셀수록_100점에_가깝고_범위를_넘지_않는다() {
        assertEquals(100, CurlingJudge.toPoints(CurlingConfig.FULL_POINT_RSSI), 0.01);
        assertEquals(0, CurlingJudge.toPoints(CurlingConfig.ZERO_POINT_RSSI), 0.01);
        assertEquals(50, CurlingJudge.toPoints(-67.5), 0.01);
        assertEquals(100, CurlingJudge.toPoints(-10), 0.01);
        assertEquals(0, CurlingJudge.toPoints(-120), 0.01);
    }

    @Test
    public void 랭킹에는_소수점_한_자리까지_정수로_저장한다() {
        assertEquals(-623, record(1, "가", -62.34).toScore());
        assertEquals(-500, record(1, "가", -50).toScore());
    }
}
