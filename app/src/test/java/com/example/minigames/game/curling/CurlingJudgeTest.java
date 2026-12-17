package com.example.minigames.game.curling;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CurlingJudgeTest {

    @Test
    public void 랭킹에는_소수점_한_자리까지_정수로_저장한다() {
        assertEquals(-523, CurlingJudge.toScore(-52.34));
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

    @Test
    public void 영점인_기록은_신호가_달라도_같은_값으로_저장한다() {
        long zero = CurlingJudge.toScore(CurlingConfig.ZERO_POINT_RSSI);
        assertEquals(zero, CurlingJudge.toScore(CurlingConfig.ZERO_POINT_RSSI - 0.5));
        assertEquals(zero, CurlingJudge.toScore(CurlingConfig.ZERO_POINT_RSSI - 30));
        assertTrue(CurlingJudge.toScore(CurlingConfig.ZERO_POINT_RSSI + 1) > zero);
    }

    @Test
    public void 백점인_기록은_신호가_달라도_같은_값으로_저장한다() {
        long full = CurlingJudge.toScore(CurlingConfig.FULL_POINT_RSSI);
        assertEquals(full, CurlingJudge.toScore(CurlingConfig.FULL_POINT_RSSI + 0.5));
        assertEquals(full, CurlingJudge.toScore(CurlingConfig.FULL_POINT_RSSI + 20));
        assertTrue(CurlingJudge.toScore(CurlingConfig.FULL_POINT_RSSI - 1) < full);
    }

    private static double pointsOf(double rssi) {
        return CurlingJudge.toPoints(CurlingJudge.toScore(rssi));
    }
}
