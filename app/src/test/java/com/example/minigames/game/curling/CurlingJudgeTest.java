package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CurlingJudgeTest {

    @Test
    public void 랭킹에는_소수점_한_자리까지_정수로_저장한다() {
        assertEquals(-623, CurlingJudge.toScore(-62.34));
        assertEquals(-500, CurlingJudge.toScore(-50));
    }

    @Test
    public void 신호가_셀수록_저장하는_값이_크다() {
        assertTrue(CurlingJudge.toScore(-50) > CurlingJudge.toScore(-50.1));
        assertTrue(CurlingJudge.toScore(-50.1) > CurlingJudge.toScore(-90));
    }

    @Test
    public void 신호가_셀수록_100점에_가깝고_범위를_넘지_않는다() {
        assertEquals(100, pointsOf(CurlingConfig.FULL_POINT_RSSI), 0.01);
        assertEquals(0, pointsOf(CurlingConfig.ZERO_POINT_RSSI), 0.01);
        assertEquals(50, pointsOf(
                (CurlingConfig.FULL_POINT_RSSI + CurlingConfig.ZERO_POINT_RSSI) / 2.0), 0.01);
        assertEquals(100, pointsOf(CurlingConfig.FULL_POINT_RSSI + 20), 0.01);
        assertEquals(0, pointsOf(CurlingConfig.ZERO_POINT_RSSI - 20), 0.01);
    }

    private static double pointsOf(double rssi) {
        return CurlingJudge.toPoints(CurlingJudge.toScore(rssi));
    }
}
